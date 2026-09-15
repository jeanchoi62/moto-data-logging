import React, {useEffect, useState} from 'react'
import { listTrackDays } from '../services/TrackDayService'
import { listSessions } from '../services/SessionService'
import { listLaps } from '../services/LapService'
import Table from 'react-bootstrap/Table'; 

const Test = () => {

    const [trackDays, setTrackDays] = useState([])

    useEffect(() => {
        listTrackDays().then((response) => {
            setTrackDays(response.data);
        }).catch(error => {
            console.error(error);
        })
    }, [])

    const [sessions, setSessions] = useState([])

    useEffect(() => {
            listSessions().then((response) => {
                setSessions(response.data);
            }).catch(error => {
                console.error(error);
            })
        }, [])

    const [laps, setLaps] = useState([])
    
    useEffect(() => {
        listLaps().then((response) => {
                setLaps(response.data);
            }).catch(error => {
                console.error(error);
            })
        }, [])
        

    const [expandedRowId, setExpandedRowId] = useState(null);
    
    const toggleSection = (id) => {
        setExpandedRowId(expandedRowId === id ? null : id);
    };


  // returns list of sessions given track id
    const listOfSessions = (ptrackId) => {
        return sessions.filter(session => session.trackDayIdFk === ptrackId);
    };

    // calculate num laps in a single given session
    const singleSessLaps = (sessionId) => {
        return laps.filter(lap => lap.sessionIdFk === sessionId).length;
    };

    // iterate through a list of sessions
    const sumArray = (numbers) => {
        return numbers.reduce((accumulator, currentValue) => accumulator + singleSessLaps(currentValue), 0);
    };

    const t = [31, 32];




    
  return (
    <section className='container'>
        <h2></h2>
        <Table hover className='table table-striped table-bordered'>
            <thead>
                <tr>
                    <th>Track Date</th>
                    <th>Track</th>
                    <th>Motorcycle</th>
                    <th># Sessions</th>
                    <th>Total # Laps</th>
                </tr>
            </thead>
            <tbody>
                {
                    trackDays.map(track => (
                        <React.Fragment key = {track.trackDayId}>
                            <tr>
                            <td onClick={() => toggleSection(track.trackDayId)}>{track.trackDate}</td>
                            <td>{track.track}</td>
                            <td>{track.motorcycle}</td>
                            <td>{sessions
                                .filter(session => session.trackDayIdFk === track.trackDayId).length}</td>
                            <td>{sumArray(sessions
                                .filter(session => session.trackDayIdFk === track.trackDayId)
                                .map(session => session.sessionId))}</td>
                            </tr>
                            {expandedRowId === track.trackDayId && (
                                <tr>
                                    <td colspan="5" class="text-center">
                                        <div>
                                            <img src="/src/assets/njmp.jpg" alt="njmp-thunderbolt-track" width="600" height="300" />
                                            <p>???</p>
                                            <p>{track.motorcycle}</p>






        <td colspan="5" class="d-flex justify-content-center align-middle">


            <table class="table table-sm table-bordered w-auto">
            <thead>
                <tr>
                    <th>Session #</th>
                    <th></th>
                </tr>
            </thead>
                <tbody>



                {
                    sessions
                    .filter(session => session.trackDayIdFk === track.trackDayId)
                    .map(session => (
                        <React.Fragment key = {session.sessionId}>
                            <tr>
                                
                                <td>{session.sessionId}</td>
                                <td> 
                                    <td colspan="5" class="d-flex justify-content-center align-middle">
                                        <table class="table table-sm table-bordered w-auto">
                                            <thead>
                                                <tr>
                                                    <th>lap #</th>
                                                    <th>Session #</th>
                                                    <th>Seconds</th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                {
                    laps
                    .filter(lap => lap.sessionIdFk === session.sessionId)
                    .map( (lap, index) => (
                        <React.Fragment key = {lap.lapId}>
                            <tr>
                                <td>{index + 1}</td>
                                <td>{lap.sessionIdFk}</td>
                                <td>{lap.lapTime}</td>
                            </tr>
                        </React.Fragment>
                ))}
                                                <tr>
                                                </tr>
                                            </tbody>
                                        </table>
                                    </td>
                                </td>
                            </tr>
                        </React.Fragment>
                ))}





                </tbody>
            </table>



      </td>






                                        </div>
                                    </td>
                                </tr>
                            
                        )}
                        </React.Fragment>
                ))}
            </tbody>
        </Table>
    </section>
  )
}

export default Test
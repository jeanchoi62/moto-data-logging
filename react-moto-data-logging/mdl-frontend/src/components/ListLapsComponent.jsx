import React, {useEffect, useState} from 'react'
import { listLaps } from '../services/LapService'
import Table from 'react-bootstrap/Table'; 

const ListLapsComponent = () => {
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

    return (
    <section className='container'>
        <h2></h2>
        <Table hover className='table table-striped table-bordered'>
            <thead>
                <tr>
                    <th>LAP #</th>
                    <th>Track Day</th>
                    <th>Session</th>
                    <th>Time in Seconds</th>
                </tr>
            </thead>
            <tbody>
                {
                    laps.map(lap => (
                        <React.Fragment key = {lap.lapId}>
                            <tr>
                                <td>{lap.lapId}</td>
                                <td>!!! PUT TRACK DAY HERE !!!</td>
                                <td>{lap.sessionIdFk}</td>
                                <td>{lap.lapTime}</td>
                            </tr>
                        </React.Fragment>
                ))}
            </tbody>
        </Table>
    </section>
  )
}

export default ListLapsComponent
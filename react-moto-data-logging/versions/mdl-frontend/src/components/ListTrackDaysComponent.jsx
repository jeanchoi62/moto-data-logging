import React, {useEffect, useState} from 'react'
import { listTrackDays } from '../services/TrackDayService'

const ListTrackDaysComponent = () => {

    const [trackDays, setTrackDays] = useState([])

    useEffect(() => {
        listTrackDays().then((response) => {
            setTrackDays(response.data);
        }).catch(error => {
            console.error(error);
        })
    }, [])



    
  return (
    <div className='container'>
        <h2></h2>
        <table className='table table-striped table-bordered'>
            <thead>
                <tr>
                    <th>Track Day id</th>
                    <th>Track Date</th>
                    <th>Track</th>
                    <th>Motorcycle</th>
                    <th># Sessions</th>
                    <th># Laps</th>
                </tr>
            </thead>
            <tbody>
                {
                    trackDays.map(track =>
                        <tr key={track.trackDayId}>
                            <td>{track.trackDayId}</td>
                            <td>{track.trackDate}</td>
                            <td>{track.track}</td>
                            <td>{track.motorcycle}</td>
                            <td>5</td>
                            <td>25</td>
                        </tr>)
                }
            </tbody>
        </table>

    </div>
  )
}

export default ListTrackDaysComponent